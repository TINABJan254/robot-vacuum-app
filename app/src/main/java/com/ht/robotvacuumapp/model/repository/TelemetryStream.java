package com.ht.robotvacuumapp.model.repository;

import com.ht.robotvacuumapp.model.entity.RobotTelemetry;

public interface TelemetryStream {

    interface Listener {
        void onTelemetry(RobotTelemetry snapshot);

        void onError(String message);

        void onUnauthorized();
    }

    void start(long robotId, Listener listener);

    void stop();
}
