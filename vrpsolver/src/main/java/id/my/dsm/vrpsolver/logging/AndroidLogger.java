package id.my.dsm.vrpsolver.logging;

import android.util.Log;

public class AndroidLogger implements Logger {
    @Override
    public void d(String tag, String msg) {
        Log.d(tag, msg);
    }

    @Override
    public void e(String tag, String msg) {
        Log.e(tag, msg);
    }
}
