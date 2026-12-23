package app.qinclock;

import android.app.Application;

public class App extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        RingService.createChannel(this);
    }
}
