#include <jni.h>
#include <unistd.h>
#include <fcntl.h>
#include <dlfcn.h>
#include <string.h>
#include <stdio.h>
#include <stdlib.h>
#include <stdarg.h>
#include <pthread.h>
#include <sys/mman.h>
#include <sys/syscall.h>

static const char *FILTER_KEYWORDS[] = {
    "xposed", "Xposed", "lsposed", "LSPosed",
    "magisk", "Magisk", "riru", "Riru",
    "zygisk", "Zygisk", "lspd", "rovo89",
    "/data/adb/"
};
static const int FILTER_KEYWORD_COUNT =
    sizeof(FILTER_KEYWORDS) / sizeof(FILTER_KEYWORDS[0]);

static int should_filter_line(const char *line) {
    if (!line) return 0;
    for (int i = 0; i < FILTER_KEYWORD_COUNT; i++) {
        if (strstr(line, FILTER_KEYWORDS[i]) != NULL) return 1;
    }
    return 0;
}

// ---- openat inline hook ----
typedef int (*openat_t)(int, const char *, int, ...);
static openat_t orig_openat = NULL;
static void *openat_addr = NULL;

static void *find_openat_addr(void) {
    void *h = dlopen("libc.so", RTLD_NOW);
    if (!h) return NULL;
    return dlsym(h, "openat");
}

// 简易 inline hook：备份前 N 字节 + 写跳转
// 生产环境建议用 Dobby / ShadowHook / xHook
static int install_inline_hook(void *target, void *replacement, void **backup) {
    if (!target || !replacement) return -1;

    // ARM64: LDR X17, #8; BR X17; .quad addr (16 bytes)
    // ARM32: LDR PC, [PC, #-4]; .word addr (8 bytes)
#if defined(__aarch64__)
    size_t patch_len = 16;
    unsigned char patch[16] = {
        0x51, 0x00, 0x00, 0x58, // LDR X17, [PC, #8]
        0x11, 0x02, 0x1F, 0xD6, // BR X17
        0, 0, 0, 0, 0, 0, 0, 0  // addr placeholder
    };
    *(void **)(patch + 8) = replacement;
#elif defined(__arm__)
    size_t patch_len = 8;
    unsigned char patch[8] = {
        0x04, 0xF0, 0x1F, 0xE5, // LDR PC, [PC, #-4]
        0, 0, 0, 0              // addr placeholder
    };
    *(void **)(patch + 4) = replacement;
#else
    return -1;
#endif

    // 备份原指令
    if (backup) {
        *backup = malloc(patch_len);
        memcpy(*backup, target, patch_len);
    }

    // 去除写保护
    long page = ((long)target) & ~4095;
    mprotect((void *)page, 8192, PROT_READ | PROT_WRITE | PROT_EXEC);

    // 写 patch
    memcpy(target, patch, patch_len);
    __builtin___clear_cache((char *)target, (char *)target + patch_len);

    return 0;
}

static int hooked_openat(int dirfd, const char *pathname, int flags, ...) {
    mode_t mode = 0;
    va_list args;
    va_start(args, flags);
    mode = va_arg(args, mode_t);
    va_end(args);

    if (pathname && strstr(pathname, "/proc/self/maps")) {
        // 创建管道，返回读端 fd，由后台线程写入清洗后的内容
        int fds[2];
        if (pipe(fds) == 0) {
            // 后台线程写清洗内容到 fds[1]
            pthread_t writer;
            int *wrfd = malloc(sizeof(int));
            *wrfd = fds[1];
            pthread_create(&writer, NULL, maps_writer_thread, wrfd);
            pthread_detach(writer);
            return fds[0];
        }
    }

    return orig_openat(dirfd, pathname, flags, mode);
}

typedef struct { int fd; } writer_arg_t;

static void *maps_writer_thread(void *arg) {
    int wfd = *(int *)arg;
    free(arg);

    int rfd = orig_openat(AT_FDCWD, "/proc/self/maps", O_RDONLY, 0);
    if (rfd < 0) { close(wfd); return NULL; }

    char buf[2048];
    ssize_t n;
    char line[1024];
    size_t line_len = 0;

    while ((n = read(rfd, buf, sizeof(buf))) > 0) {
        for (ssize_t i = 0; i < n; i++) {
            char c = buf[i];
            line[line_len++] = c;
            if (c == '\n' || line_len >= sizeof(line) - 1) {
                line[line_len] = '\0';
                if (!should_filter_line(line)) {
                    write(wfd, line, line_len);
                }
                line_len = 0;
            }
        }
    }
    if (line_len > 0 && !should_filter_line(line)) {
        write(wfd, line, line_len);
    }

    close(rfd);
    close(wfd);
    return NULL;
}

JNIEXPORT void JNICALL
Java_com_mt_grabber_NativeMaps_nativeInit(JNIEnv *env, jclass clazz, jstring pkg) {
    openat_addr = find_openat_addr();
    if (!openat_addr) return;

    install_inline_hook(openat_addr, (void *)hooked_openat, (void **)&orig_openat);
}
