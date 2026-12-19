import java.util.*;
import java.util.function.*;
public class Main {

    public static void main(String[] args) throws Exception {
int k=args.length; Supplier<Integer> s=new Supplier<>(){ int c=k; public Integer get(){ return c++ + k; } }; s.get(); int r=s.get();
        if(r==1){
            System.out.println("MARK1");
        }
        if(r==3){
            System.out.println("MARK2");
        }

    }
}
