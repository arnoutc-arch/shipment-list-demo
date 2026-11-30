package dev.ancaghenade.shipmentlistdemo.consumer;

import io.awspring.cloud.sqs.annotation.SqsListener;

public class DownloadConsumer {

    @SqsListener("shipment-download-queue")
    public void receive(String payload){

        System.out.println(
                "Download Queue Received"
        );

        System.out.println(payload);
    }
}
