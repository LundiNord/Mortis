import java.util.*;
public class Main {

    public static void main(String[] args) {
 Scanner in=new Scanner(System.in);
 int n=args.length;
Integer a=Integer.valueOf(n), b=Integer.valueOf(n*n); a=a+1; b=b+1;
        if(a.equals(b)){
            System.out.println("MARK1");
        }
        if(!a.equals(b)){
            System.out.println("MARK2");
        }
        if(a.compareTo(b)<0){
            System.out.println("MARK3");
        }
        if(a.compareTo(b)==0){
            System.out.println("MARK4");
        }

    }
}
