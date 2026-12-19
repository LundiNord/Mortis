import java.util.*;
import java.util.function.*;
public class Main {
static int n;
    public static void main(String[] args) throws Exception {
TreeMap<String,Integer> t=new TreeMap<>((a,b)->{ n++; return b.compareTo(a); }); t.put("a",1); t.put("b",2);
        if(n>0){
            System.out.println("MARK1");
        }
        if(t.firstKey().equals("b")){
            System.out.println("MARK2");
        }

    }
}
