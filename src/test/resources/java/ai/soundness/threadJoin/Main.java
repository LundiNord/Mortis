import java.util.*;
import java.util.function.*;
public class Main {

    public static void main(String[] args) throws Exception {
int[] a={0}; Thread t=new Thread(()->a[0]=5); t.start(); t.join();
        if(a[0]==5){
            System.out.println("MARK1");
        }

    }
}
