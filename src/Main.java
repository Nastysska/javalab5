import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.regex.*;

public class  Main{
    private static final int K = 3;

    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        FileService io = new FileService();
        while (true) {
            System.out.println("1) Рядок з найбільшою кількістю слів");
            System.out.println("2) Шифрування");
            System.out.println("3) Дешифрування");
            System.out.println("4) Частота HTML-тегів");
            System.out.println("5) Завантажити .ser");
            System.out.println("0) Вихід");
            System.out.print("Вибір: ");
            String c = sc.nextLine();
            if (c.equals("1")) findMaxLine(sc, io);
            else if (c.equals("2")) encrypt(sc, io);
            else if (c.equals("3")) decrypt(sc, io);
            else if (c.equals("4")) tagCount(sc, io);
            else if (c.equals("5")) loadObj(sc, io);
            else if (c.equals("0")) { System.out.println("Вихід"); break; }
            else System.out.println("Невірно");
        }
    }

    static void findMaxLine(Scanner sc, FileService io) {
        System.out.print("Вхідний файл: ");
        Path in = Paths.get(sc.nextLine());
        try {
            List<String> lines = Files.readAllLines(in, StandardCharsets.UTF_8);
            int max = -1, idx = -1;
            for (int i = 0; i < lines.size(); i++) {
                String s = lines.get(i).trim();
                if (s.isEmpty()) continue;
                int count = s.split("\\s+").length;
                if (count > max) { max = count; idx = i; }
            }
            if (idx >= 0) {
                System.out.println(lines.get(idx));
                io.save(Paths.get("result.ser"), new Result(idx, max, lines.get(idx)));
            } else System.out.println("Немає рядків");
        } catch (Exception e) { System.out.println(e.getMessage()); }
    }

    static void encrypt(Scanner sc, FileService io) {
        System.out.print("Вхідний файл: "); Path in = Paths.get(sc.nextLine());
        System.out.print("Вихідний файл: "); Path out = Paths.get(sc.nextLine());
        try (Reader r = new InputStreamReader(Files.newInputStream(in), StandardCharsets.UTF_8);
             Writer w = new OutputStreamWriter(Files.newOutputStream(out), StandardCharsets.UTF_8)) {
            int c;
            while ((c = r.read()) != -1) w.write(Alpha.shift((char)c, K));
            io.save(Paths.get("enc.ser"), new Meta(in.toString(), out.toString(), K, true));
            System.out.println("Зашифровано у: " + out);
        } catch (Exception e) { System.out.println(e.getMessage()); }
    }

    static void decrypt(Scanner sc, FileService io) {
        System.out.print("Вхідний файл: "); Path in = Paths.get(sc.nextLine());
        System.out.print("Вихідний файл: "); Path out = Paths.get(sc.nextLine());
        try (Reader r = new InputStreamReader(Files.newInputStream(in), StandardCharsets.UTF_8);
             Writer w = new OutputStreamWriter(Files.newOutputStream(out), StandardCharsets.UTF_8)) {
            int c;
            while ((c = r.read()) != -1) w.write(Alpha.unshift((char)c, K));
            io.save(Paths.get("dec.ser"), new Meta(in.toString(), out.toString(), K, false));
            System.out.println("Розшифровано у: " + out);
        } catch (Exception e) { System.out.println(e.getMessage()); }
    }

    static void tagCount(Scanner sc, FileService io) {
        System.out.print("URL: "); String u = sc.nextLine();
        try {
            String html = new String(new URL(u).openStream().readAllBytes(), StandardCharsets.UTF_8);
            Matcher m = Pattern.compile("</?\\s*([a-zA-Z0-9:-]+)").matcher(html);
            Map<String,Integer> map = new HashMap<>();
            while (m.find()) {
                String tag = m.group(1).toLowerCase();
                if (map.containsKey(tag)) map.put(tag, map.get(tag) + 1);
                else map.put(tag, 1);
            }
            List<String> keys = new ArrayList<>(map.keySet());
            Collections.sort(keys);
            System.out.println("Лексикографічно:");
            for (String k : keys) System.out.println(k + "=" + map.get(k));

            List<Map.Entry<String,Integer>> entries = new ArrayList<>(map.entrySet());
            entries.sort(new Comparator<Map.Entry<String,Integer>>() {
                public int compare(Map.Entry<String,Integer> a, Map.Entry<String,Integer> b) {
                    int cmp = a.getValue().compareTo(b.getValue());
                    if (cmp == 0) return a.getKey().compareTo(b.getKey());
                    return cmp;
                }
            });
            System.out.println("\nЗа частотою:");
            for (Map.Entry<String,Integer> e : entries)
                System.out.println(e.getKey() + "=" + e.getValue());

            io.save(Paths.get("tags.ser"), (Serializable) map);
        } catch (Exception e) { System.out.println(e.getMessage()); }
    }

    static void loadObj(Scanner sc, FileService io) {
        System.out.print("Шлях до .ser: ");
        try {
            Object o = io.load(Paths.get(sc.nextLine()));
            System.out.println("Об'єкт: " + o);
        } catch (Exception e) { System.out.println(e.getMessage()); }
    }
}

class FileService {
    void save(Path p, Serializable o) {
        try (ObjectOutputStream s = new ObjectOutputStream(Files.newOutputStream(p))) {
            s.writeObject(o);
        } catch (Exception e) { System.out.println(e.getMessage()); }
    }
    Object load(Path p) {
        try (ObjectInputStream s = new ObjectInputStream(Files.newInputStream(p))) {
            return s.readObject();
        } catch (Exception e) { throw new RuntimeException(e); }
    }
}

class Result implements Serializable {
    int line, count; String text;
    Result(int l,int c,String t){line=l;count=c;text=t;}
    public String toString(){return "line="+line+", count="+count+", text="+text;}
}

class Meta implements Serializable {
    String in,out; int key; boolean enc;
    Meta(String i,String o,int k,boolean e){in=i;out=o;key=k;enc=e;}
    public String toString(){return (enc?"enc ":"dec ")+in+" -> "+out+" key="+key;}
}

class Alpha {
    private static final String UA_UP = "АБВГҐДЕЄЖЗИІЇЙКЛМНОПРСТУФХЦЧШЩЬЮЯ";
    private static final String UA_LO = "абвгґдеєжзиіїйклмнопрстуфхцчшщьюя";
    private static final String LA_UP = "ABCDEFGHIJKLMNOPQRSTUVWXYZ";
    private static final String LA_LO = "abcdefghijklmnopqrstuvwxyz";

    static char shift(char c, int k) {
        int i = UA_UP.indexOf(c); if (i >= 0) return UA_UP.charAt((i + k) % UA_UP.length());
        i = UA_LO.indexOf(c); if (i >= 0) return UA_LO.charAt((i + k) % UA_LO.length());
        i = LA_UP.indexOf(c); if (i >= 0) return LA_UP.charAt((i + k) % LA_UP.length());
        i = LA_LO.indexOf(c); if (i >= 0) return LA_LO.charAt((i + k) % LA_LO.length());
        return c;
    }

    static char unshift(char c, int k) {
        int i = UA_UP.indexOf(c); if (i >= 0) return UA_UP.charAt((i - k + UA_UP.length()) % UA_UP.length());
        i = UA_LO.indexOf(c); if (i >= 0) return UA_LO.charAt((i - k + UA_LO.length()) % UA_LO.length());
        i = LA_UP.indexOf(c); if (i >= 0) return LA_UP.charAt((i - k + LA_UP.length()) % LA_UP.length());
        i = LA_LO.indexOf(c); if (i >= 0) return LA_LO.charAt((i - k + LA_LO.length()) % LA_LO.length());
        return c;
    }
}
