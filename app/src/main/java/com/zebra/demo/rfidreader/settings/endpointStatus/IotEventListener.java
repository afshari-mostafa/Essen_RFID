package com.zebra.demo.rfidreader.settings.endpointStatus;

public interface IotEventListener {
    void onIotEvent(IotEventData eventData);
}