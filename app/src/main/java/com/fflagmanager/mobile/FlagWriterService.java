package com.fflagmanager.mobile;

import android.os.RemoteException;

import java.io.File;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;

public class FlagWriterService extends IFlagWriter.Stub {
    @Override
    public boolean writeConfig(String json) throws RemoteException {
        if (json == null || json.trim().isEmpty()) return false;
        File directory = new File("/data/local/tmp");
        if (!directory.isDirectory() && !directory.mkdirs()) return false;
        File target = new File(directory, "ClientAppSettings.json");
        try (FileOutputStream output = new FileOutputStream(target, false)) {
            output.write(json.getBytes(StandardCharsets.UTF_8));
            output.flush();
            return target.isFile() && target.length() > 0;
        } catch (Exception error) {
            return false;
        }
    }

    public void destroy() {
        System.exit(0);
    }
}
