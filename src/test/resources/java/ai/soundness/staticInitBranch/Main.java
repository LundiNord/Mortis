public class Main {
    static int n;
    public static void main(String[] args) {
        if(args.length>0){
            new Q();
        }
        if(n==0){
            System.out.println("MARK1");
        }
        if(n==7){
            System.out.println("MARK2");
        }
        n=1;
        new Q();
        if(n==1){
            System.out.println("MARK3");
        }
        if(n==7){
            System.out.println("MARK4");
        }
    }
}
class Q{static{
        Main.n=7;
}}
