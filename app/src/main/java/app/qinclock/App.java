package app.qinclock;

import android.app.Application;

import androidx.appcompat.app.AppCompatDelegate;

public class App extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        RingService.createChannel(this);
        AppCompatDelegate.setDefaultNightMode(Store.nightMode(this));
    }
}
