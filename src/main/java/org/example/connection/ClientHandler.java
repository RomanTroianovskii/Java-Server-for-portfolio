package org.example.connection;

import org.example.protocol.VarInt;

import java.io.*;
import java.net.Socket;
import java.util.UUID;

public class ClientHandler implements Runnable {
    private final Socket socket;

    public ClientHandler(Socket socket) {
        this.socket = socket;
    }

    @Override
    public void run() {
        try (InputStream in = socket.getInputStream();
             OutputStream out = socket.getOutputStream()) {

            // ---- Handshake ----
            int packetLength = readVarInt(in);
            byte[] packetData = readNBytes(in, packetLength);
            ByteArrayInputStream packetIn = new ByteArrayInputStream(packetData);
            readVarInt(packetIn); // packet id
            int nextState = parseHandshake(packetIn);

            if (nextState == 2) { // Login state
                handleLogin(in, out);
            }

            System.out.println("Клиент подключился: " + socket.getInetAddress());

        } catch (IOException e) {
            System.out.println("Ошибка соединения: " + e.getMessage());
        }
    }

    private int parseHandshake(ByteArrayInputStream in) throws IOException {
        readVarInt(in); // protocol version
        readString(in); // server address
        in.read(); in.read(); // port (2 bytes)
        return readVarInt(in); // next state
    }

    private void handleLogin(InputStream in, OutputStream out) throws IOException {
        // Чтение Login Start
        int len = readVarInt(in);
        ByteArrayInputStream li = new ByteArrayInputStream(readNBytes(in, len));
        readVarInt(li); // packet id
        String playerName = readString(li);

        // ---- Login Success ----
        UUID playerUUID = UUID.randomUUID();
        String loginJson = String.format("{\"name\":\"%s\",\"id\":\"%s\", \"properties:[]\"}", playerName, playerUUID.toString());

        ByteArrayOutputStream login = new ByteArrayOutputStream();
        VarInt.write(login, 0x02); // packet id Login Success
        writeString(login, loginJson);
        sendPacket(out, login.toByteArray(), false);

        // ---- Join Game ----
        ByteArrayOutputStream join = new ByteArrayOutputStream();
        VarInt.write(join, 0x26); // Join Game
        join.write(intToBytes(1)); // Entity ID
        join.write((byte) 0);      // Gamemode (Survival)
        writeString(join, "minecraft:overworld"); // Dimension
        sendPacket(out, join.toByteArray(), false);
    }

    // ---- Вспомогательные методы ----
    private int readVarInt(InputStream in) throws IOException {
        int numRead = 0, result = 0;
        byte read;
        do {
            int byteRead = in.read();
            if (byteRead == -1) throw new EOFException("Клиент закрыл соединение");
            read = (byte) byteRead;
            result |= (read & 0b01111111) << (7 * numRead);
            numRead++;
            if (numRead > 5) throw new IOException("VarInt слишком большой");
        } while ((read & 0b10000000) != 0);
        return result;
    }

    private byte[] readNBytes(InputStream in, int len) throws IOException {
        if (len < 0 || len > 1024 * 1024) throw new IOException("Некорректная длина пакета: " + len);
        byte[] buffer = new byte[len];
        int read = 0;
        while (read < len) {
            int r = in.read(buffer, read, len - read);
            if (r == -1) throw new EOFException("Клиент закрыл соединение");
            read += r;
        }
        return buffer;
    }

    private String readString(InputStream in) throws IOException {
        int length = readVarInt(in);
        byte[] bytes = readNBytes(in, length);
        return new String(bytes);
    }

    private void writeString(OutputStream out, String s) throws IOException {
        byte[] b = s.getBytes();
        VarInt.write(out, b.length);
        out.write(b);
    }

    private void sendPacket(OutputStream out, byte[] data, boolean compress) throws IOException {
        ByteArrayOutputStream packetBuffer = new ByteArrayOutputStream();
        packetBuffer.write(data); // без сжатия
        byte[] finalPacket = packetBuffer.toByteArray();

        ByteArrayOutputStream outBuffer = new ByteArrayOutputStream();
        VarInt.write(outBuffer, finalPacket.length);
        outBuffer.write(finalPacket);
        out.write(outBuffer.toByteArray());
        out.flush();
    }

    private byte[] intToBytes(int val) {
        return new byte[]{
                (byte) (val >>> 24),
                (byte) (val >>> 16),
                (byte) (val >>> 8),
                (byte) val
        };
    }
}