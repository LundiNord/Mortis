public class Main {
    static int n;
    static void f(int k){
        if(k>0){
            n=1;
        }else{
            n=2;
            throw new RuntimeException();
        }
    }
    public static void main(String[] args) {
        try{
            f(args.length);
        }catch(RuntimeException e){
            if(n==2){
                System.out.println("MARK1");
            }
        }
        if(n==1){
            System.out.println("MARK2");
        }
    }
}
