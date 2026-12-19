import java.util.*;
import java.util.function.*;
public class Main {
static int n;
    public static void main(String[] args) throws Exception {
Iterator<Integer> it=java.util.stream.Stream.iterate(1,x->{ n++; return x+1; }).iterator(); it.next(); it.next(); it.next();
        if(n>0){
            System.out.println("MARK1");
        }

    }
}
