package com.docucare.app.model;

/** One public / Islamic holiday received from the AlAdhan API (entity). */
public class Holiday {

    private final String name;
    private final long date; // midnight, same format as every other date in the app

    public Holiday(String name, long date) {
        this.name = name;
        this.date = date;
    }

    public String getName() { return name; }

    public long getDate() { return date; }
}