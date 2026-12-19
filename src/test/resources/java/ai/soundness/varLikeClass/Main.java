import java.util.*;
public class Main {
static int f(int[] Box){ if(Box.length>1) return Box[0]; return 0; }
    public static void main(String[] args) {
 Scanner in=new Scanner(System.in);
 int n=args.length;
int[] Box=new int[n+2]; Box[0]=3;
        if(Box[0]==3){
            System.out.println("MARK1");
        }
        if(f(Box)==3){
            System.out.println("MARK2");
        }
        if(Box.length==2){
            System.out.println("MARK3");
        }

    }
}
class Box{ static int length=9; int a; }