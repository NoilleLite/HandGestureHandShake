package com.gesture.LockKey;

import java.io.File;
import java.util.LinkedList;
import java.util.Queue;

public class HandshakeData {
    Queue<File> data;

    public HandshakeData() {
        data = new LinkedList<>();
    }

    public HandshakeData(HandshakeData handshakeData) {
        this.data = new  LinkedList<>(handshakeData.data);
    }


    public void addData(File file){
        data.offer(file);
    }

    public File removeData(){
        if (data.isEmpty()){
            System.out.println("There is no data left.");
            return null;
        }
        return data.poll();
    }





}
