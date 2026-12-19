public class Main {
    static int n;
    public static void main(String[] args) {
        Co.R.hit();
        Co.G.hit();
        if(n==3){
            System.out.println("MARK1");
        }
        if(Co.R.next()==Co.G){
            System.out.println("MARK2");
        }
        if(Co.valueOf("R")==Co.R){
            System.out.println("MARK3");
        }
    }
}
enum Co{R(1),G(2); int k; Co(int k){
        this.k=k;
        System.out.println("MARK4");
    } void hit(){Main.n+=k;} Co next(){return this==R?G:G;}}
