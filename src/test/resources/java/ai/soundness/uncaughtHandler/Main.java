import java.util.*;
import java.util.function.*;
public class Main {
static volatile int n;
    public static void main(String[] args) throws Exception {
Thread t=new Thread(()->{ throw new RuntimeException(); }); t.setUncaughtExceptionHandler((a,e)->n=1); t.start(); t.join();
        if(n==1){
            System.out.println("MARK1");
        }

    }
}
