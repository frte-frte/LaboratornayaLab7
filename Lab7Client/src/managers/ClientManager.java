package managers;

import application.Client;
import data.Data;
import data.User;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.util.NoSuchElementException;
import java.util.Scanner;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class ClientManager {
    private static final String SERVER_IP = "localhost";
    private static final int SERVER_PORT = Client.getPORT();
    private User user;
    Scanner scanner = new Scanner(System.in);

    public ClientManager() {
    }

    public User startLog() {
        User user = null;
        System.out.println(Client.ANSI_GREEN + "Клиент запущен." + Client.ANSI_RESET);

        while (user == null) {
                System.out.println(Client.ANSI_GREEN + "Войдите в аккаунт (log_in) или зарегистрируйтесь (reg)" + Client.ANSI_RESET);
                String regCommand = scanner.nextLine().trim();

                switch (regCommand) {
                    case ("reg"):
                        user = reg();
                        break;
                    case ("log_in"):
                        user = logIn();
                        break;
                    case ("exit"):
                        System.out.println(Client.ANSI_YELLOW + "Клиент закончил работу!" + Client.ANSI_RESET);
                        System.exit(0);
                    default:
                        System.out.println(Client.ANSI_YELLOW + "Неизвестная команда!" + Client.ANSI_RESET);
                }
             }
        return user;
        }

    public void start() {
        user = startLog();
        try {
            while (true) {
                System.out.println("Введите команду:");
                String commands = scanner.nextLine().trim();
                String[] command = commands.split(" ");
                if (!command[0].equals("execute_script")) {
                    Data clientData = new CommandManager(command, user).commandToObj();
                    if (clientData != null) {
                        try {
                            System.out.println(sendAndReceive(clientData));
                        } catch (RuntimeException e) {
                            System.out.println("Сервер недоступен");
                        }
                    }
                } else {
                    new CommandManager(command, user).commandToObj();
                }
            }
        } catch (NoSuchElementException exception) {
            System.out.println("\u001B[33m" + "Введена пустая строка!" + "\u001B[0m");
        }
        scanner.close();
    }

    public String sendAndReceive(Data clientData) {
        try (Socket socket = new Socket(SERVER_IP, SERVER_PORT);
             ObjectOutputStream outputStream = new ObjectOutputStream(socket.getOutputStream());
             ObjectInputStream inputStream = new ObjectInputStream(socket.getInputStream())) {

            socket.setSoTimeout(100000);

            outputStream.writeObject(clientData);
            outputStream.flush();

            Data response = (Data) inputStream.readObject();
            return "Получен ответ от сервера:\n" + response.getParam()[0];
        } catch (SocketTimeoutException e) {
            throw new RuntimeException("Сервер недоступен", e);
        } catch (IOException | ClassNotFoundException e) {
            throw new RuntimeException(e);
        }
    }

    public User reg() {
        try {
            System.out.println(Client.ANSI_GREEN + "Введите логин:" + Client.ANSI_RESET);
            String login = scanner.nextLine();
            System.out.println(Client.ANSI_GREEN + "Введите пароль:" + Client.ANSI_RESET);
            String password = scanner.nextLine();
            User user = new User(login, password);
            Data data = new Data("reg", new String[]{}, user);
            String serverAnswer = sendAndReceive(data);
            System.out.println(serverAnswer);
            Pattern pattern = Pattern.compile("уже существует");
            Matcher matcher = pattern.matcher(serverAnswer);
            if (matcher.find()) {
                return null;
            } else {
                return user;
            }
        } catch (RuntimeException e) {
            System.out.println("Ошибка регистрации!\n");
        }
        return null;
    }

    public User logIn() {
        try {
            System.out.println(Client.ANSI_GREEN + "Введите логин:" + Client.ANSI_RESET);
            String login = scanner.nextLine();
            System.out.println(Client.ANSI_GREEN + "Введите пароль:" + Client.ANSI_RESET);
            String password = scanner.nextLine();
            User user = new User(login, password);
            Data data = new Data("log_in", new String[]{}, user);
            String serverAnswer = sendAndReceive(data);
            System.out.println(serverAnswer);
            Pattern pattern1 = Pattern.compile("Не верный пароль!");
            Pattern pattern2 = Pattern.compile("не зарегистрирован");
            Matcher matcher1 = pattern1.matcher(serverAnswer);
            Matcher matcher2 = pattern2.matcher(serverAnswer);
            if (matcher1.find() | matcher2.find()) {
                return null;
            } else {
                return user;
            }
        } catch (RuntimeException e) {
            System.out.println("Ошибка входа!\n");
        }
        return null;
    }
}
