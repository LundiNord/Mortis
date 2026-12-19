public class Main {
    static int n;
    static void f(int k){
        for(int i=0;i<k;i++){
            n=1;
            return;
        }
        n=2;
    }
    public static void main(String[] args) {
        f(args.length);
        if(n==1){
            System.out.println("MARK1");
        }
        if(n==2){
            System.out.println("MARK2");
        }
    }
}
