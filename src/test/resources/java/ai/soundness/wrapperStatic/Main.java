import java.util.*;
import java.util.function.*;
public class Main {

    public static void main(String[] args) throws Exception {
Integer.parseInt("5"); int s=0; for(String a:args){ try { s+=Integer.parseInt(a); } catch(Exception e){ s-=1; } }
        if(s==-1){
            System.out.println("MARK1");
        }
        if(s==1){
            System.out.println("MARK2");
        }
        if(s==18){
            System.out.println("MARK3");
        }
        if(s==0){
            System.out.println("MARK4");
        }
        if(s==-2){
            System.out.println("MARK5");
        }

    }
}
