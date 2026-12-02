package com.fnthero.manhwa.models;

import lombok.Data;

@Data
public class ResponseMessage {
    private boolean result;
    private String message;
    private Object data;

    public ResponseMessage(boolean result, String message) {
        this.result = result;
        this.message = message;
        this.data = null;
    }

    public ResponseMessage(boolean result, String message, Object data) {
        this.result = result;
        this.message = message;
        this.data = data;
    }

}