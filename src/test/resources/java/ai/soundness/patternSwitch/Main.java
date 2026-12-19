import java.util.*;
import java.util.function.*;
public class Main {

    public static void main(String[] args) throws Exception {
Object o=args.length>0?"abc":(Object)5; int r=switch(o){ case String s when s.length()>5 -> 1; case String s -> 2; case Integer i -> 3; default -> 4; };
        if(r==2){
            System.out.println("MARK1");
        }
        if(r==3){
            System.out.println("MARK2");
        }

    }
}
