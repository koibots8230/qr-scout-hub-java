package com.koibots.scout.hub.ui;

import java.awt.Window;
import java.awt.event.ActionEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

import javax.swing.AbstractAction;
import javax.swing.Action;

/**
 * A class to manage application Windows.
 */
public class WindowManager
{
    /**
     * A listener interface for add and remove events.
     */
    public interface Listener {
        void windowAdded(Window window, Action action);
        void windowRemoved(Window window, Action action);
    }

    private final Map<Window, Action> windows = new LinkedHashMap<>();

    private final java.util.List<Listener> listeners = new java.util.ArrayList<>();

    public void addListener(Listener listener) {
        listeners.add(listener);

        // Synchronize the new listener with existing windows.
        windows.forEach((window, action) ->
                listener.windowAdded(window, action));
    }

    public void removeListener(Listener listener) {
        listeners.remove(listener);
    }

    public void registerWindow(Window window, String title) {

        if (windows.containsKey(window)) {
            return;
        }

        Action action = new AbstractAction(title) {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (!window.isDisplayable()) {
                    return;
                }

                window.setVisible(true);
                window.toFront();
            }
        };

        windows.put(window, action);

        window.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosed(WindowEvent e) {
                unregisterWindow(window);
            }
        });

        for (Listener listener : listeners) {
            listener.windowAdded(window, action);
        }
    }

    public void unregisterWindow(Window window) {
        Action action = windows.remove(window);

        if (action == null) {
            return;
        }

        for (Listener listener : listeners) {
            listener.windowRemoved(window, action);
        }
    }

    public Action getAction(Window window) {
        return windows.get(window);
    }

    public Collection<Window> getWindows() {
        return Collections.unmodifiableCollection(
                windows.keySet());
    }

    public boolean isRegistered(Window window) {
        return windows.containsKey(window);
    }

    public void closeAll() {
        for(Window window : windows.keySet()) {
            unregisterWindow(window);
            window.dispose();
        }

        windows.clear();
    }
}
