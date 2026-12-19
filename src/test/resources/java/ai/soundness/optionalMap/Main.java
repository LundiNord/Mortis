import java.util.*;
import java.util.function.*;
public class Main {

    public static void main(String[] args) throws Exception {
String r=Optional.of(new P()).map(p->{ p.x=2; return p.x+"!"; }).orElse("z");
        if(r.equals("2!")){
            System.out.println("MARK1");
        }

    }
}
class P{ int x; }