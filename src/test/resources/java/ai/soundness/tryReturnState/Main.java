public class Main {
    static int n;
    static void f(String[] a){
        try{
            int x=Integer.parseInt(a[0]);
            n=1;
            return;
        }catch(RuntimeException e){
            n=2;
        }
    }
    public static void main(String[] args) {
        f(args);
        if(n==1){
            System.out.println("MARK1");
        }
        if(n==2){
            System.out.println("MARK2");
        }
    }
}
