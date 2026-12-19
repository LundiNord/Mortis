public class Main {
    public static void main(String[] args) {
        try{
            throw new MyE(4);
        }catch(MyE e){
            if(e.c==4){
                System.out.println("MARK1");
            }
        }
    }
}
class MyE extends RuntimeException{int c; MyE(int c){this.c=c;}}
