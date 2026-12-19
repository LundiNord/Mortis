public class Main {
    static int n;
    public static void main(String[] args) {
        try(Rs r=new Rs()){
            if(n==1){
                System.out.println("MARK1");
            }
        }catch(Exception e){
            System.out.println("MARK9");
        }
        if(n==3){
            System.out.println("MARK2");
        }
    }
}
class Rs implements AutoCloseable{Rs(){Main.n=1;} public void close(){Main.n=3;}}
