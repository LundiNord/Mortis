import java.util.*;
import java.util.function.*;
public class Main {

    public static void main(String[] args) throws Exception {
EnumMap<E,Integer> t=new EnumMap<>(E.class); t.put(E.B,4);
        if(t.get(E.B)==4){
            System.out.println("MARK1");
        }
        if(t.get(E.A)==null){
            System.out.println("MARK2");
        }

    }
}
enum E{ A,B }