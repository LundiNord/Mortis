import java.util.*;
import java.util.function.*;
public class Main {

    public static void main(String[] args) throws Exception {
M l=new M(); l.put("a",1); l.putAll(Map.of("b",2));
        if(l.n==2){
            System.out.println("MARK1");
        }
        if(l.size()==2){
            System.out.println("MARK2");
        }

    }
}
class M extends HashMap<String,Integer>{ int n; public Integer put(String k,Integer v){ n++; return super.put(k,v); } }