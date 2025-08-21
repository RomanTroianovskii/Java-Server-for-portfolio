package org.example;

import org.example.connection.ClientHandler;
import java.net.ServerSocket;
import java.net.Socket;

public class Main {
    public static void main(String[] args) throws Exception {
        int port = 25565;
        try (ServerSocket serverSocket = new ServerSocket(port)) {
            System.out.println("⚡️ Мини-Minecraft сервер запущен на порту " + port);

            while (true) {
                Socket socket = serverSocket.accept();
                System.out.println("🔗 Новое подключение: " + socket.getInetAddress());
                new Thread(new ClientHandler(socket)).start();
            }
        }
    }
}