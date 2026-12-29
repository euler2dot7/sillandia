// SPDX-License-Identifier: GPL-3.0-or-later
package it.sillabe.sillandia.domain.port;

/** Runs something a little later. */
public interface Scheduler {

    interface Cancellable {
        void cancel();
    }

    Cancellable after(int millis, Runnable task);
}
