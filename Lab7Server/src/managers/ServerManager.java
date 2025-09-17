package managers;

import application.Main;
import data.Data;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.BindException;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ServerManager {
    private static final int PORT = Main.getPORT();
    private final int THREAD_COUNT = 10;
    private ServerSocket serverSocket;
    private ExecutorService clientHandlerPool;

    public ServerManager() {
        openServer();
    }

    public void start(CollectionManager collectionManager, DatabaseManager databaseManager) {
        clientHandlerPool = Executors.newFixedThreadPool(THREAD_COUNT);
        while (true) {
            try {
                Socket clientSocket = serverSocket.accept();
                clientHandlerPool.execute(() -> handleClient(clientSocket, collectionManager, databaseManager));
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        }
    }

    public void openServer() {
        try {
            serverSocket = new ServerSocket();
            serverSocket.bind(new InetSocketAddress(PORT));
            System.out.println(Main.ANSI_GREEN + "Сервер запущен! Ожидание подключений по порту: "
                    + Main.ANSI_RESET + PORT);
        } catch (BindException e) {
            System.out.println(Main.ANSI_RED + "Порт " + PORT + " уже используется!" + Main.ANSI_RESET);
            System.exit(0);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    private void handleClient(Socket clientSocket, CollectionManager collectionManager, DatabaseManager databaseManager) {
        try (Socket socket = clientSocket;
             ObjectInputStream inputStream = new ObjectInputStream(socket.getInputStream());
             ObjectOutputStream outputStream = new ObjectOutputStream(socket.getOutputStream())) {

            Data clientData = (Data) inputStream.readObject();
            System.out.println(Main.ANSI_GREEN + "Получено сообщение от клиента " + Main.ANSI_RESET
                    + socket.getRemoteSocketAddress() + ": " + clientData);

            Data serverData = new Data("serverData",
                    new String[]{new CommandManager(clientData).serverWork(collectionManager, databaseManager.getConnection())},
                    clientData.getUser());

            outputStream.writeObject(serverData);
            outputStream.flush();
        } catch (IOException e) {
            System.out.println("Сервер недоступен");
        } catch (ClassNotFoundException e) {
            throw new RuntimeException(e);
        }
    }
}