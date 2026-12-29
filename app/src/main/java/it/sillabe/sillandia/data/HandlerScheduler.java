// SPDX-License-Identifier: GPL-3.0-or-later
package it.sillabe.sillandia.data;

import android.os.Handler;
import android.os.Looper;
import it.sillabe.sillandia.domain.port.Scheduler;

/** Runs delayed tasks on the main thread. */
public final class HandlerScheduler implements Scheduler {
    private final Handler handler = new Handler(Looper.getMainLooper());

    @Override
    public Cancellable after(int millis, final Runnable task) {
        handler.postDelayed(task, millis);
        return () -> handler.removeCallbacks(task);
    }
}
