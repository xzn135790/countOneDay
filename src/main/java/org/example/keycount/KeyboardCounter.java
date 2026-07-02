package org.example.keycount;

import com.sun.jna.platform.win32.Kernel32;
import com.sun.jna.Pointer;
import com.sun.jna.platform.win32.User32;
import com.sun.jna.platform.win32.WinDef.HINSTANCE;
import com.sun.jna.platform.win32.WinDef.LPARAM;
import com.sun.jna.platform.win32.WinDef.LRESULT;
import com.sun.jna.platform.win32.WinDef.WPARAM;
import com.sun.jna.platform.win32.WinUser;
import com.sun.jna.platform.win32.WinUser.HHOOK;
import com.sun.jna.platform.win32.WinUser.KBDLLHOOKSTRUCT;
import com.sun.jna.platform.win32.WinUser.LowLevelKeyboardProc;
import com.sun.jna.platform.win32.WinUser.MSG;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

public class KeyboardCounter {
    public interface KeyPressHandler {
        void onKeyPressed(String keyName);
    }

    private final KeyPressHandler handler;
    private volatile boolean counting = true;
    private volatile boolean running;
    private volatile int hookThreadId;
    private HHOOK hook;
    private LowLevelKeyboardProc keyboardProc;
    private Thread hookThread;

    public KeyboardCounter(KeyPressHandler handler) {
        this.handler = handler;
    }

    public synchronized void start() throws InterruptedException {
        if (running) {
            return;
        }

        final CountDownLatch started = new CountDownLatch(1);
        hookThread = new Thread(new Runnable() {
            public void run() {
                runMessageLoop(started);
            }
        }, "key-count-keyboard-hook");
        hookThread.setDaemon(true);
        hookThread.start();

        if (!started.await(5, TimeUnit.SECONDS) || hook == null) {
            throw new IllegalStateException("Windows keyboard hook startup failed");
        }
        running = true;
    }

    public synchronized void stop() {
        if (!running) {
            return;
        }
        running = false;
        if (hookThreadId != 0) {
            User32.INSTANCE.PostThreadMessage(hookThreadId, WinUser.WM_QUIT, new WPARAM(0), new LPARAM(0));
        }
        if (hookThread != null) {
            try {
                hookThread.join(2000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }

    public void setCounting(boolean counting) {
        this.counting = counting;
    }

    public boolean isCounting() {
        return counting;
    }

    private void runMessageLoop(CountDownLatch started) {
        hookThreadId = Kernel32.INSTANCE.GetCurrentThreadId();
        keyboardProc = new LowLevelKeyboardProc() {
            public LRESULT callback(int nCode, WPARAM wParam, KBDLLHOOKSTRUCT info) {
                if (nCode >= 0 && counting && isKeyDownMessage(wParam)) {
                    handler.onKeyPressed(VirtualKeyNames.nameFor(info.vkCode));
                }
                LPARAM pointer = new LPARAM(Pointer.nativeValue(info.getPointer()));
                return User32.INSTANCE.CallNextHookEx(hook, nCode, wParam, pointer);
            }
        };

        HINSTANCE module = Kernel32.INSTANCE.GetModuleHandle(null);
        hook = User32.INSTANCE.SetWindowsHookEx(WinUser.WH_KEYBOARD_LL, keyboardProc, module, 0);
        started.countDown();
        if (hook == null) {
            return;
        }

        MSG msg = new MSG();
        while (User32.INSTANCE.GetMessage(msg, null, 0, 0) != 0) {
            User32.INSTANCE.TranslateMessage(msg);
            User32.INSTANCE.DispatchMessage(msg);
        }
        User32.INSTANCE.UnhookWindowsHookEx(hook);
        hook = null;
    }

    private boolean isKeyDownMessage(WPARAM wParam) {
        int message = wParam.intValue();
        return message == WinUser.WM_KEYDOWN || message == WinUser.WM_SYSKEYDOWN;
    }
}
