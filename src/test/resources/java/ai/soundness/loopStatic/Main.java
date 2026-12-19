public class Main {
    static int n;
    static void inc(){
        n++;
    }
    public static void main(String[] args) {
        for(int i=0;i<args.length;i++){
            inc();
            if(n==2){
                System.out.println("MARK1");
            }
        }
        if(n==0){
            System.out.println("MARK2");
        }
    }
}
