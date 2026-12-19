import java.util.*;
import java.util.function.*;
public class Main {

    public static void main(String[] args) throws Exception {
boolean a=args.length>0; boolean b=a^true; a&=b; b|=a;
        if(!a){
            System.out.println("MARK1");
        }
        if(b){
            System.out.println("MARK2");
        }
        if(!b){
            System.out.println("MARK3");
        }

    }
}
