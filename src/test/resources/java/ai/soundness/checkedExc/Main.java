public class Main {
    static int n;
    static void f(int k) throws Exception{
        if(k==1){
            n=1;
            throw new Exception("a");
        }
        n=2;
    }
    public static void main(String[] args) {
        try{
            f(args.length);
        }catch(Exception e){
            if(n==1){
                System.out.println("MARK1");
            }
        }
        if(n==2){
            System.out.println("MARK2");
        }
    }
}
