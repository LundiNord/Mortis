import java.util.*;
import java.util.function.*;
public class Main {

    public static void main(String[] args) throws Exception {
Map<String,P> g=new LinkedHashMap<>(); g.put("a",new P()); for(Map.Entry<String,P> e:g.entrySet()){ e.getValue().x=8; }
        if(g.get("a").x==8){
            System.out.println("MARK1");
        }

    }
}
class P{ int x; }