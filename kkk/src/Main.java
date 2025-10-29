import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

import java.awt.Point;
import java.io.*;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.*;
import java.util.function.Consumer;
import java.util.stream.Collectors;

// Аннотации и классы для задания 2
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
@interface MyAnnotation {
    int timesToExecute() default 0;
}

class MyClass {
    public int sum(int a, int b) {
        return a + b;
    }

    @MyAnnotation(timesToExecute = 2)
    public double sqrt(double a) {
        return Math.sqrt(a);
    }

    public void info() {
        // Пустой метод для демонстрации
    }

    protected int sub(int a, int b) {
        return a - b;
    }

    @MyAnnotation(timesToExecute = 3)
    protected double div(double a, double b) {
        return a / b;
    }

    @MyAnnotation(timesToExecute = 2)
    protected void superInfo() {
        // Пустой метод для демонстрации
    }

    @MyAnnotation(timesToExecute = 0)
    private int mul(int a, int b) {
        return a * b;
    }

    @MyAnnotation(timesToExecute = 1)
    private double power(double a, double b) {
        return Math.pow(a, b);
    }

    private void secretInfo() {
        // Пустой метод для демонстрации
    }
}

// Классы для задания 1
interface IMovingStrategy {
    void move(Point position);
}

class MovingStrategyHelicopter implements IMovingStrategy {
    @Override
    public void move(Point position) {
        position.setLocation(position.getX() + 100, position.getY());
    }
}

class MovingStrategyNone implements IMovingStrategy {
    @Override
    public void move(Point position) {
        // Без движения
    }
}

class MovingStrategyOnHorse implements IMovingStrategy {
    @Override
    public void move(Point position) {
        position.setLocation(position.getX() + 30, position.getY());
    }
}

class MovingStrategySlowStep implements IMovingStrategy {
    @Override
    public void move(Point position) {
        position.setLocation(position.getX() + 10, position.getY());
    }
}

class MovingStrategyWalking implements IMovingStrategy {
    @Override
    public void move(Point location) {
        location.setLocation(location.getX() + 20, location.getY());
    }
}

class Character {
    private final String title;
    private final Point coordinates;
    private IMovingStrategy movementMethod;

    public Character(String title, IMovingStrategy movementMethod) {
        this.title = title;
        this.coordinates = new Point(0, 0);
        this.movementMethod = movementMethod;
    }

    @Override
    public String toString() {
        String movementName = movementMethod.getClass().getSimpleName()
                .replace("MovingStrategy", "")
                .replace("None", "Stationary");

        return String.format("Character name: %-12s\tPosition: %.1f, %.1f\t\tMovement: %s",
                title, coordinates.getX(), coordinates.getY(), movementName);
    }

    public IMovingStrategy getMovementMethod() {
        return movementMethod;
    }

    public void setMovementMethod(IMovingStrategy movementMethod) {
        this.movementMethod = movementMethod;
    }

    void performMovement() {
        this.movementMethod.move(this.coordinates);
    }
}

// Классы для задания 3
class Dictionary {
    private final Map<String, String> dictionary = new HashMap<>();

    public Dictionary(String filePath) throws InvalidFileFormatException, FileReadException {
        try (BufferedReader reader = new BufferedReader(new FileReader(filePath))) {
            String line;
            while ((line = reader.readLine()) != null) {
                String[] parts = line.split("\\|");
                if (parts.length != 2) {
                    throw new InvalidFileFormatException("Invalid file format: " + line);
                }
                dictionary.put(parts[0].trim().toLowerCase(), parts[1].trim().toLowerCase());
            }
        } catch (IOException e) {
            throw new FileReadException("Error reading file: " + e.getMessage());
        }
    }

    public String translateText(String input) {
        String[] words = input.split("\\s+");
        StringBuilder result = new StringBuilder();

        for (int wordId = 0; wordId < words.length; wordId++) {
            String word = words[wordId].toLowerCase();

            // Убираем знаки препинания в конце слова для лучшего сопоставления
            String cleanWord = word.replaceAll("[^a-zA-Zа-яА-Я0-9]$", "");

            // Сначала пытаемся найти точное совпадение
            String translation = dictionary.get(cleanWord);

            // Если точного совпадения нет, ищем частичное совпадение
            if (translation == null) {
                translation = findBestMatch(cleanWord);
            }

            if (translation != null) {
                result.append(translation);
            } else {
                // Если перевода нет, оставляем оригинальное слово
                result.append(words[wordId]);
            }

            if (wordId < words.length - 1) {
                result.append(" ");
            }
        }
        return result.toString();
    }

    private String findBestMatch(String input) {
        return dictionary.keySet().stream()
                .filter(input::startsWith)
                .max(Comparator.comparingInt(String::length))
                .orElse(null);
    }
}

class FileReadException extends Exception {
    public FileReadException(String message) {
        super(message);
    }
}

class InvalidFileFormatException extends Exception {
    public InvalidFileFormatException(String message) {
        super(message);
    }
}

// Главный класс приложения
public class Main extends Application {
    private static final Map<String, Consumer<Character>> ACTION_MAP = new HashMap<>();

    static {
        ACTION_MAP.put("Оставаться на месте", character -> character.setMovementMethod(new MovingStrategyNone()));
        ACTION_MAP.put("Идти пешком", character -> character.setMovementMethod(new MovingStrategyWalking()));
        ACTION_MAP.put("Медленный шаг", character -> character.setMovementMethod(new MovingStrategySlowStep()));
        ACTION_MAP.put("Ехать на лошади", character -> character.setMovementMethod(new MovingStrategyOnHorse()));
        ACTION_MAP.put("Лететь на вертолете", character -> character.setMovementMethod(new MovingStrategyHelicopter()));
    }

    private Character monarch;
    private Character antagonist;
    private Character hero;

    // Компоненты GUI
    private TabPane tabPane;
    private TextArea outputArea1, outputArea2, outputArea3, outputArea4;
    private Dictionary currentDictionary;

    public static void main(String[] args) {
        // Отключаем предупреждения о нативных методах
        System.setProperty("prism.verbose", "false");
        System.setProperty("javafx.verbose", "false");

        launch(args);
    }

    @Override
    public void start(Stage primaryStage) {
        try {
            initializeCharacters();

            primaryStage.setTitle("Курсовая работа - Приложение с графическим интерфейсом");
            primaryStage.setMinWidth(800);
            primaryStage.setMinHeight(600);

            tabPane = new TabPane();
            tabPane.getTabs().addAll(
                    createTab1(),
                    createTab2(),
                    createTab3(),
                    createTab4()
            );

            Scene scene = new Scene(tabPane);
            primaryStage.setScene(scene);
            primaryStage.show();
        } catch (Exception e) {
            e.printStackTrace();
            showAlert("Ошибка запуска: " + e.getMessage());
        }
    }

    private void initializeCharacters() {
        monarch = new Character("Monarch", new MovingStrategyWalking());
        antagonist = new Character("Antagonist", new MovingStrategySlowStep());
        hero = new Character("Hero", new MovingStrategyNone());
    }

    // Задание 1 - Управление персонажами
    private Tab createTab1() {
        Tab tab = new Tab("Задание 1 - Персонажи");

        VBox mainLayout = new VBox(10);
        mainLayout.setPadding(new Insets(10));

        // Выбор действия
        HBox controlPanel = new HBox(10);
        controlPanel.setAlignment(Pos.CENTER_LEFT);

        Label actionLabel = new Label("Выберите действие:");
        ComboBox<String> actionComboBox = new ComboBox<>();
        actionComboBox.getItems().addAll(ACTION_MAP.keySet());
        actionComboBox.setValue("Идти пешком");

        Button executeButton = new Button("Выполнить движение");

        controlPanel.getChildren().addAll(actionLabel, actionComboBox, executeButton);

        // Область вывода
        outputArea1 = new TextArea();
        outputArea1.setEditable(false);
        outputArea1.setPrefHeight(400);

        // Инициализация начального состояния
        updateOutput1();

        // Обработчик кнопки
        executeButton.setOnAction(e -> {
            String selectedAction = actionComboBox.getValue();
            Consumer<Character> action = ACTION_MAP.get(selectedAction);
            if (action != null) {
                action.accept(hero);
                performMovementCycle();
                updateOutput1();
            }
        });

        mainLayout.getChildren().addAll(controlPanel, outputArea1);
        tab.setContent(mainLayout);

        return tab;
    }

    private void performMovementCycle() {
        monarch.performMovement();
        antagonist.performMovement();
        hero.performMovement();
    }

    private void updateOutput1() {
        StringBuilder sb = new StringBuilder();
        sb.append("Текущее состояние персонажей:\n");
        sb.append("========================================\n");
        sb.append(monarch.toString()).append("\n");
        sb.append(antagonist.toString()).append("\n");
        sb.append(hero.toString()).append("\n");
        sb.append("========================================\n");
        outputArea1.setText(sb.toString());
    }

    // Задание 2 - Рефлексия и аннотации
    private Tab createTab2() {
        Tab tab = new Tab("Задание 2 - Рефлексия");

        VBox mainLayout = new VBox(10);
        mainLayout.setPadding(new Insets(10));

        Button executeButton = new Button("Выполнить методы с аннотациями");

        outputArea2 = new TextArea();
        outputArea2.setEditable(false);
        outputArea2.setPrefHeight(400);

        executeButton.setOnAction(e -> executeAnnotatedMethods());

        mainLayout.getChildren().addAll(executeButton, outputArea2);
        tab.setContent(mainLayout);

        return tab;
    }

    private void executeAnnotatedMethods() {
        StringBuilder output = new StringBuilder();
        MyClass obj = new MyClass();

        Map<Class<?>, Object> DEFAULT_VALUES = Map.of(
                int.class, 5,
                double.class, 7.4,
                float.class, 8.3f,
                boolean.class, true,
                String.class, "class"
        );

        Arrays.stream(MyClass.class.getDeclaredMethods())
                .filter(method -> method.isAnnotationPresent(MyAnnotation.class))
                .filter(this::isNonPublicMethod)
                .forEach(method -> {
                    int timesToExecute = method.getAnnotation(MyAnnotation.class).timesToExecute();
                    method.setAccessible(true);
                    output.append("Метод: ").append(method.getName())
                            .append(", выполняется ").append(timesToExecute).append(" раз(а)\n");

                    for (int i = 0; i < timesToExecute; i++) {
                        try {
                            Object[] parameters = generateParameters(method.getParameterTypes(), DEFAULT_VALUES);
                            Object result = method.invoke(obj, parameters);
                            output.append("  Вызов ").append(i + 1).append(": результат = ").append(result).append("\n");
                        } catch (IllegalAccessException | InvocationTargetException ex) {
                            output.append("  Ошибка выполнения: ").append(ex.getMessage()).append("\n");
                        }
                    }
                    output.append("\n");
                });

        outputArea2.setText(output.toString());
    }

    private boolean isNonPublicMethod(Method method) {
        int modifiers = method.getModifiers();
        return Modifier.isPrivate(modifiers) || Modifier.isProtected(modifiers);
    }

    private Object[] generateParameters(Class<?>[] parameterTypes, Map<Class<?>, Object> defaultValues) {
        return Arrays.stream(parameterTypes)
                .map(type -> {
                    Object value = defaultValues.get(type);
                    if (value == null) {
                        throw new RuntimeException("Тип параметра " + type.getName() + " не поддерживается!");
                    }
                    return value;
                })
                .toArray();
    }

    // Задание 3 - Переводчик
    private Tab createTab3() {
        Tab tab = new Tab("Задание 3 - Переводчик");

        VBox mainLayout = new VBox(10);
        mainLayout.setPadding(new Insets(10));

        // Выбор файлов
        HBox filePanel = new HBox(10);
        filePanel.setAlignment(Pos.CENTER_LEFT);

        Button chooseDictButton = new Button("Выбрать файл словаря");
        Button chooseTextButton = new Button("Выбрать файл текста");

        filePanel.getChildren().addAll(chooseDictButton, chooseTextButton);

        // Ввод текста
        Label inputLabel = new Label("Введите текст для перевода:");
        TextArea inputArea = new TextArea();
        inputArea.setPrefHeight(150);
        inputArea.setPromptText("Введите текст здесь...");

        // Кнопка перевода
        Button translateButton = new Button("Перевести");

        // Область вывода
        outputArea3 = new TextArea();
        outputArea3.setEditable(false);
        outputArea3.setPrefHeight(200);

        // Обработчики
        chooseDictButton.setOnAction(e -> chooseDictionaryFile(inputArea));
        chooseTextButton.setOnAction(e -> chooseTextFile(inputArea));
        translateButton.setOnAction(e -> translateText(inputArea.getText()));

        mainLayout.getChildren().addAll(filePanel, inputLabel, inputArea, translateButton,
                new Label("Результат перевода:"), outputArea3);
        tab.setContent(mainLayout);

        return tab;
    }

    private void chooseDictionaryFile(TextArea inputArea) {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Выберите файл словаря");
        File file = fileChooser.showOpenDialog(null);
        if (file != null) {
            try {
                currentDictionary = new Dictionary(file.getAbsolutePath());
                String currentText = inputArea.getText();
                if (!currentText.isEmpty()) {
                    String result = currentDictionary.translateText(currentText);
                    outputArea3.setText(result);
                }
                showAlert("Словарь загружен: " + file.getName());
            } catch (Exception e) {
                showAlert("Ошибка загрузки словаря: " + e.getMessage());
            }
        }
    }

    private void chooseTextFile(TextArea inputArea) {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Выберите файл с текстом");
        File file = fileChooser.showOpenDialog(null);
        if (file != null) {
            try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
                StringBuilder content = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) {
                    content.append(line).append("\n");
                }
                inputArea.setText(content.toString());
            } catch (IOException e) {
                showAlert("Ошибка чтения файла: " + e.getMessage());
            }
        }
    }

    private void translateText(String text) {
        if (text.isEmpty()) {
            showAlert("Введите текст для перевода");
            return;
        }

        if (currentDictionary == null) {
            showAlert("Сначала выберите файл словаря");
            return;
        }

        try {
            String result = currentDictionary.translateText(text);
            outputArea3.setText(result);
        } catch (Exception e) {
            outputArea3.setText("Ошибка перевода: " + e.getMessage());
        }
    }

    // Задание 4 - Методы работы с коллекциями
    private Tab createTab4() {
        Tab tab = new Tab("Задание 4 - Методы коллекций");

        VBox mainLayout = new VBox(10);
        mainLayout.setPadding(new Insets(10));

        // Выбор метода
        HBox methodPanel = new HBox(10);
        methodPanel.setAlignment(Pos.CENTER_LEFT);

        Label methodLabel = new Label("Выберите метод:");
        ComboBox<String> methodComboBox = new ComboBox<>();
        methodComboBox.getItems().addAll(
                "calculateMean - Вычисление среднего",
                "modifyStrings - Модификация строк",
                "getDistinctSquares - Уникальные квадраты",
                "fetchLastItem - Последний элемент",
                "calculateEvenSum - Сумма четных чисел",
                "createCharacterMap - Создание карты символов"
        );
        methodComboBox.setValue("calculateMean - Вычисление среднего");

        methodPanel.getChildren().addAll(methodLabel, methodComboBox);

        // Поля ввода
        VBox inputPanel = new VBox(5);
        TextField inputField1 = new TextField();
        inputField1.setPromptText("Введите данные (через запятую для чисел, через ; для строк)");

        inputPanel.getChildren().addAll(
                new Label("Входные данные:"),
                inputField1
        );

        // Кнопка выполнения
        Button executeButton = new Button("Выполнить метод");

        // Область вывода
        outputArea4 = new TextArea();
        outputArea4.setEditable(false);
        outputArea4.setPrefHeight(300);

        // Обработчик
        executeButton.setOnAction(e -> executeCollectionMethod(
                methodComboBox.getValue(),
                inputField1.getText()
        ));

        mainLayout.getChildren().addAll(methodPanel, inputPanel, executeButton,
                new Label("Результат:"), outputArea4);
        tab.setContent(mainLayout);

        return tab;
    }

    private void executeCollectionMethod(String method, String input1) {
        StringBuilder result = new StringBuilder();

        try {
            switch (method.split(" - ")[0]) {
                case "calculateMean":
                    List<Integer> numbers = parseIntegerList(input1);
                    result.append("Список: ").append(numbers).append("\n");
                    result.append("Среднее значение: ").append(calculateMean(numbers).orElse(0.0));
                    break;

                case "modifyStrings":
                    List<String> strings = parseStringList(input1);
                    result.append("Исходный список: ").append(strings).append("\n");
                    result.append("Модифицированный список: ").append(modifyStrings(strings));
                    break;

                case "getDistinctSquares":
                    List<Integer> nums = parseIntegerList(input1);
                    result.append("Исходный список: ").append(nums).append("\n");
                    result.append("Уникальные квадраты: ").append(getDistinctSquares(nums));
                    break;

                case "fetchLastItem":
                    List<String> items = parseStringList(input1);
                    result.append("Список: ").append(items).append("\n");
                    try {
                        result.append("Последний элемент: ").append(fetchLastItem(items));
                    } catch (Exception e) {
                        result.append("Ошибка: ").append(e.getMessage());
                    }
                    break;

                case "calculateEvenSum":
                    int[] array = parseIntArray(input1);
                    result.append("Массив: ").append(Arrays.toString(array)).append("\n");
                    result.append("Сумма четных чисел: ").append(calculateEvenSum(array));
                    break;

                case "createCharacterMap":
                    List<String> stringList = parseStringList(input1);
                    result.append("Список: ").append(stringList).append("\n");
                    result.append("Результирующая карта: ").append(createCharacterMapFixed(stringList));
                    break;
            }
        } catch (Exception e) {
            result.append("Ошибка выполнения: ").append(e.getMessage());
        }

        outputArea4.setText(result.toString());
    }

    // Вспомогательные методы для парсинга
    private List<Integer> parseIntegerList(String input) {
        if (input.isEmpty()) return Arrays.asList(1, 2, 3, 4, 5);
        return Arrays.stream(input.split(","))
                .map(String::trim)
                .map(Integer::parseInt)
                .collect(Collectors.toList());
    }

    private List<String> parseStringList(String input) {
        if (input.isEmpty()) return Arrays.asList("apple", "banana", "cherry");
        return Arrays.stream(input.split(";"))
                .map(String::trim)
                .collect(Collectors.toList());
    }

    private int[] parseIntArray(String input) {
        if (input.isEmpty()) return new int[]{1, 2, 3, 4, 5, 6};
        return Arrays.stream(input.split(","))
                .map(String::trim)
                .mapToInt(Integer::parseInt)
                .toArray();
    }

    // Методы из задания 4
    public OptionalDouble calculateMean(List<Integer> numbers) {
        return numbers.stream()
                .mapToDouble(Integer::doubleValue)
                .average();
    }

    public List<String> modifyStrings(List<String> strings) {
        return strings.stream()
                .map(String::toUpperCase)
                .map(s -> "_new_" + s)
                .collect(Collectors.toCollection(ArrayList::new));
    }

    public List<Integer> getDistinctSquares(List<Integer> numbers) {
        return numbers.stream()
                .collect(Collectors.groupingBy(n -> n, Collectors.counting()))
                .entrySet()
                .stream()
                .filter(e -> e.getValue() == 1)
                .map(e -> e.getKey() * e.getKey())
                .collect(Collectors.toList());
    }

    public <T> T fetchLastItem(Collection<T> collection) {
        if (collection.isEmpty()) {
            throw new NoSuchElementException("Коллекция пуста");
        }

        Iterator<T> iterator = collection.iterator();
        T last = iterator.next();

        while (iterator.hasNext()) {
            last = iterator.next();
        }
        return last;
    }

    public int calculateEvenSum(int[] numbers) {
        return Arrays.stream(numbers)
                .filter(n -> n % 2 == 0)
                .reduce(0, Integer::sum);
    }

    // Исправленный метод createCharacterMap
    public Map<String, String> createCharacterMapFixed(List<String> strings) {
        Map<String, String> result = new HashMap<>();
        for (String s : strings) {
            if (s != null && !s.isEmpty()) {
                result.put(String.valueOf(s.charAt(0)), s.substring(1));
            }
        }
        return result;
    }

    private void showAlert(String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Информация");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}