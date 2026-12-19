import java.util.*;
import java.util.function.*;
public class Main {
static int g(int a,int b){ while(b!=0){ int t=a%b; a=b; b=t; } return a; }
    public static void main(String[] args) throws Exception {
        if(g(12,18)==6){
            System.out.println("MARK1");
        }

    }
}
