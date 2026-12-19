import java.util.*;
import java.util.function.*;
public class Main {
static int c; static int f(){ while(true){ try { return 3; } finally { c++; } } }
    public static void main(String[] args) throws Exception {
        if(f()==3){
            System.out.println("MARK1");
        }
        if(c==1){
            System.out.println("MARK2");
        }

    }
}
