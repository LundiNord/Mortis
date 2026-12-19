import java.util.*;
import java.util.function.*;
public class Main {

    public static void main(String[] args) throws Exception {
int a=args.length; String s=a>1?"many":a==1?"one":"none";
        if(s.equals("many")){
            System.out.println("MARK1");
        }
        if(s.equals("one")){
            System.out.println("MARK2");
        }
        if(s.equals("none")){
            System.out.println("MARK3");
        }

    }
}
