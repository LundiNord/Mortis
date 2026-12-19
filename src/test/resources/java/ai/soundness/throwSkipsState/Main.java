public class Main {
    static int n;
    public static void main(String[] args) {
        try{
            f(args.length);
            n=3;
        }catch(RuntimeException e){
            n=n+10;
        }
        if(n==11){
            System.out.println("MARK1");
        }
        if(n==3){
            System.out.println("MARK2");
        }
    }
    static void f(int k){
        n=1;
        if(k>0){
            throw new RuntimeException();
        }
    }
}
