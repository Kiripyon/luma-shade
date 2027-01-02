package com.supershade.shizuku;

import android.content.Context;
import androidx.annotation.Keep;
import java.io.BufferedReader;
import java.io.InputStreamReader;

@Keep
public class ShadeCommanderService extends IShadeCommander.Stub {

    @Keep
    public ShadeCommanderService() {
    }

    @Keep
    public ShadeCommanderService(Context context) {
    }

    @Override
    public boolean exec(String[] cmd) {
        try {
            Process process = new ProcessBuilder(cmd).start();
            try {
                return process.waitFor() == 0;
            } finally {
                process.getInputStream().close();
                process.getErrorStream().close();
                process.getOutputStream().close();
                process.destroy();
            }
        } catch (Exception e) {
            return false;
        }
    }

    @Override
    public String execForOutput(String[] cmd) {
        try {
            Process process = new ProcessBuilder(cmd).start();
            try {
                BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) {
                    if (sb.length() > 0) sb.append("\n");
                    sb.append(line);
                }
                return sb.toString().trim();
            } finally {
                process.getInputStream().close();
                process.getErrorStream().close();
                process.getOutputStream().close();
                process.destroy();
            }
        } catch (Exception e) {
            return "";
        }
    }

    // Android has no shell command for either of these, so they call the system services
    // directly. This process runs as the shell user, which is allowed to.
    @Override
    public boolean connectSavedWifi(int networkId) {
        try {
            Object binder = Class.forName("android.os.ServiceManager")
                    .getMethod("getService", String.class).invoke(null, "wifi");
            Object wifi = Class.forName("android.net.wifi.IWifiManager$Stub")
                    .getMethod("asInterface", android.os.IBinder.class).invoke(null, binder);
            for (java.lang.reflect.Method m : wifi.getClass().getMethods()) {
                if (!m.getName().equals("connect")) continue;
                Class<?>[] types = m.getParameterTypes();
                Object[] args = new Object[types.length];
                for (int i = 0; i < types.length; i++) {
                    if (types[i] == int.class) args[i] = networkId;
                    else if (types[i] == String.class) args[i] = "com.android.shell";
                    else if (types[i] == android.os.Bundle.class) args[i] = new android.os.Bundle();
                }
                m.invoke(wifi, args);
                return true;
            }
        } catch (Throwable ignored) {
        }
        return false;
    }

    @Override
    @android.annotation.SuppressLint("MissingPermission")
    public boolean setBluetoothDevice(String address, boolean connect) {
        try {
            try {
                Class.forName("android.app.ActivityThread")
                        .getMethod("initializeMainlineModules").invoke(null);
            } catch (Throwable ignored) {
                // Already set up.
            }
            android.bluetooth.BluetoothAdapter adapter = android.bluetooth.BluetoothAdapter.getDefaultAdapter();
            if (adapter == null) return false;
            Object device = adapter.getRemoteDevice(address);
            Object result = android.bluetooth.BluetoothDevice.class
                    .getMethod(connect ? "connect" : "disconnect").invoke(device);
            if (result instanceof Integer) return (Integer) result == 0;
            return !Boolean.FALSE.equals(result);
        } catch (Throwable e) {
            return false;
        }
    }

    public void destroy() {
        System.exit(0);
    }
}
