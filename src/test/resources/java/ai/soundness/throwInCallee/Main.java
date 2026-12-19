public class Main {
    static int n;
    static void f(int k){
        n=1;
        if(k>0){
            throw new RuntimeException();
        }
        n=2;
    }
    public static void main(String[] args) {
        try{
            f(args.length);
        }catch(RuntimeException e){
            System.out.println("MARK3");
        }
        if(n==1){
            System.out.println("MARK1");
        }
        if(n==2){
            System.out.println("MARK2");
        }
    }
}
