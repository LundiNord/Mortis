public class Main {
    public static void main(String[] args) {
        int c=0;
        for(int i=0;i<args.length;i++){
            for(int j=0;j<2;j++){
                c++;
                if(c==3){
                    System.out.println("MARK1");
                }
            }
        }
        if(c==4){
            System.out.println("MARK2");
        }
        if(c==0){
            System.out.println("MARK3");
        }
    }
}
