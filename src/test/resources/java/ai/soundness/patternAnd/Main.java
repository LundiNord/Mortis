import java.util.*;
import java.util.function.*;
public class Main {

    public static void main(String[] args) throws Exception {
Object o=args.length>0?"abc":(Object)5; int r=0; if(o instanceof String s&&s.length()==3) r=1; else if(o instanceof Integer i&&i==5) r=2;
        if(r==1){
            System.out.println("MARK1");
        }
        if(r==2){
            System.out.println("MARK2");
        }

    }
}
