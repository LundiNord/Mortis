import java.util.*;
import java.util.function.*;
public class Main {

    public static void main(String[] args) throws Exception {
Map<String,Integer> g=new HashMap<>(); g.put("a",1); for(var e:g.entrySet()) e.setValue(5);
        if(g.get("a")==5){
            System.out.println("MARK1");
        }

    }
}
