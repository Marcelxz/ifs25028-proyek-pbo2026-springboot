package org.delcom.ifs25028springbootquizmaker.framework.view;

/** File hasil upload yang ditahan di memori sampai dipakai (nama + isi selalu berpasangan). */
final class PendingUpload {

    private final String name;
    private final byte[] data;

    PendingUpload(String name, byte[] data) {
        this.name = name;
        this.data = data;
    }

    String name() {
        return name;
    }

    byte[] data() {
        return data;
    }
}