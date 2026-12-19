import java.util.*;
import java.util.function.*;
public class Main {
static volatile int n;
    public static void main(String[] args) throws Exception {
var ex=java.util.concurrent.Executors.newFixedThreadPool(1); var f=ex.submit(()->{ n=7; return 8; }); int r=f.get(); ex.shutdown();
        if(r==8){
            System.out.println("MARK1");
        }
        if(n==7){
            System.out.println("MARK2");
        }

    }
}
