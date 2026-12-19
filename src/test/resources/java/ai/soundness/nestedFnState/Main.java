public class Main {
    static int n;
    static int next(){
        n++;
        return n;
    }
    public static void main(String[] args) {
        int r=next()+next()*10;
        if(r==21){
            System.out.println("MARK1");
        }
        if(n==2){
            System.out.println("MARK2");
        }
    }
}
