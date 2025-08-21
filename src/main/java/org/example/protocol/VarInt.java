package org.example.protocol;

import java.io.*;

public class VarInt {
    public static int read(InputStream in) throws IOException {
        int numRead = 0;
        int result = 0;
        byte read;
        do {
            int byteRead = in.read();
            if (byteRead == -1) throw new EOFException("Клиент закрыл соединение");
            read = (byte) byteRead;

            int value = (read & 0b01111111);
            result |= (value << (7 * numRead));

            numRead++;
            if (numRead > 5) throw new IOException("VarInt слишком большой");

        } while ((read & 0b10000000) != 0);
        return result;
    }
    public static void write(OutputStream out, int value) throws IOException {
        do {
            byte temp = (byte)(value & 0b01111111);
            value >>>= 7;
            if (value != 0) {
                temp |= 0b10000000;
            }
            out.write(temp);
        } while (value != 0);
    }
}