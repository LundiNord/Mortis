import java.util.*;
import java.util.function.*;
public class Main {

    public static void main(String[] args) throws Exception {
Function<Integer,Function<Integer,Integer>> f=a->b->a-b; int r=f.apply(5).apply(3);
        if(r==2){
            System.out.println("MARK1");
        }

    }
}
