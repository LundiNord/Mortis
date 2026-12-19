public class Main {
    static int n;
    public static void main(String[] args) {
        Thread t=new Thread(new W());
        t.start();
        try{
            t.join();
        }catch(InterruptedException e){
        }
        if(n==4){
            System.out.println("MARK1");
        }
    }
}
class W implements Runnable{public void run(){Main.n=4;}}
