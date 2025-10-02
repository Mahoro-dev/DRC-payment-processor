package com.comza.payer.utils;

public class Utils {

    public static String getStackString(Exception ex) {
        String errorStackTrace = "";
        StackTraceElement[] stack = ex.getStackTrace();

        for (int i = 0; i < stack.length; i++) {
            if (errorStackTrace.length() == 0) {
                errorStackTrace = errorStackTrace + stack[i].toString();
            } else {
                errorStackTrace = errorStackTrace + "|" + stack[i].toString();
            }
        }

        return errorStackTrace;
    }
}
