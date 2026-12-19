public class Main {
    static int n;
    static int hit(){
        System.out.println("MARK1");
        return 3;
    }
    public static void main(String[] args) {
        int k=args.length;
        int loc=0;
        int r=switch(k){
            case 1->{
                n=5;
                loc=2;
                yield 1;
            }
            case 2->hit();
            default->0;
        };
        if(n==5){
            System.out.println("MARK2");
        }
        if(loc==2){
            System.out.println("MARK3");
        }
        if(r==3){
            System.out.println("MARK4");
        }
        if(n==0){
            System.out.println("MARK5");
        }
    }
}
