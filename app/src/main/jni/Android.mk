LOCAL_PATH := $(call my-dir)

include $(CLEAR_VARS)
LOCAL_MODULE := mtg_native
LOCAL_SRC_FILES := native_maps.c
LOCAL_LDLIBS := -llog -lpthread
LOCAL_CFLAGS := -O2 -fvisibility=hidden
include $(BUILD_SHARED_LIBRARY)
