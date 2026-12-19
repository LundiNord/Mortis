import java.util.*;
import java.util.function.*;
public class Main {

    public static void main(String[] args) throws Exception {
try { throw new E(7); } catch(E e){
        if(e.code==7){
            System.out.println("MARK1");
        }
 }
    }
}
class E extends RuntimeException{ int code; E(int c){ super("m"+c); code=c; } }