Zebrunner Carina Demo
==================

Feel free to support the development with a [**donation**](https://www.paypal.com/donate/?hosted_button_id=MNHYYCYHAKUVA) for the next improvements.

<p align="center">
  <a href="https://zebrunner.com/"><img alt="Zebrunner" src="https://github.com/zebrunner/zebrunner/raw/master/docs/img/zebrunner_intro.png"></a>
</p>

### Getting started
* Install and configure JDK 11+
* Install and configure [Apache Maven 3.6.0+](http://maven.apache.org/)
* Download and start the latest [Selenium standalone server](http://www.seleniumhq.org/download/)
* Download the latest version of [Eclipse](http://www.eclipse.org/downloads/) and install [TestNG plugin](http://testng.org/doc/download.html)
* [Read Carina documentation](https://zebrunner.github.io/carina/)

### Import to Eclipse
If generation is successfully complete, you would see a new project folder with a name equal to the artifactId attribute specified during generation, so navigate to that folder (where pom.xml is located) and execute the following Maven task:
```
mvn clean eclipse:eclipse
```
By executing this command, Maven should resolve all dependencies, downloading required libraries to your local repository and generating Eclipse classpath. Before importing new project to Eclipse, you should link your IDE to your Maven repository by executing the following task:
```
mvn -Dworkspace=<path_to_workspace> eclipse:configure-workspace
```
Here you have to specify the absolute path to the Eclipse workspace. After that, restart Eclipse IDE. Now you can import generated projects such as "Existing Java Project" into Eclipse IDE.
Generate Eclipse workspace using command:
```
mvn clean eclipse:eclipse
```

### Run tests
```
mvn clean test -Dsuite=api
```


### Run the mobile tests on a Zebrunner MCloud farm
The mobile suites run on the devices of a [Zebrunner MCloud](https://github.com/zebrunner/mcloud) farm. The address of the farm, the access token and the device filters are never kept in the repository: they come from the system properties (`-Dmcloud.url=...`), the environment variables (`MCLOUD_URL`) or the file `~/.config/carina-demo/farm.properties` (another file: `MCLOUD_CONFIG`), in this order. The environment variable of a setting is its name in upper case: `mcloud.android.real.deviceName` is `MCLOUD_ANDROID_REAL_DEVICE_NAME`.

| Setting | Environment variable | Description |
| --- | --- | --- |
| `mcloud.url` | `MCLOUD_URL` | the farm, `https://mcloud.example.com` (the hub path `/mcloud/wd/hub` is added) |
| `mcloud.token` | `MCLOUD_TOKEN` | an access token of your STF user (STF, Settings, Keys); it is sent as the basic authentication of the hub URL |
| `mcloud.user` | `MCLOUD_USER` | the user of the basic authentication, any name (`carina` by default): STF knows the user by the token |
| `mcloud.android.deviceName`, `mcloud.android.udid`, `mcloud.android.platformVersion` | `MCLOUD_ANDROID_DEVICE_NAME`, `MCLOUD_ANDROID_UDID`, `MCLOUD_ANDROID_PLATFORM_VERSION` | the Android devices of the tests of the device (any device, the dummy devices of the farm too): one value or a comma separated list; the version also as a range (`12-14`) or a minimum (`13+`) |
| `mcloud.android.real.deviceName`, `mcloud.android.real.udid`, `mcloud.android.real.platformVersion` | `MCLOUD_ANDROID_REAL_DEVICE_NAME`, ... | the Android devices that run real apps and Chrome (the demo app, `android.xml`, `android-dragAndDrop.xml`): keep the dummy devices out; the `mcloud.android.*` filters by default |
| `mcloud.ios.deviceName`, `mcloud.ios.udid`, `mcloud.ios.platformVersion` | `MCLOUD_IOS_DEVICE_NAME`, ... | the iOS devices |
| `mcloud.android.app` | `MCLOUD_ANDROID_APP` | another build of the demo app for the smoke tests |

```
# ~/.config/carina-demo/farm.properties, chmod 600
mcloud.url=https://mcloud.example.com
mcloud.token=<access token>
mcloud.android.real.deviceName=Phone_1,Phone_2
```

The smoke tests of the farm (`mcloud_smoke_android.xml`, `mcloud_smoke_ios.xml`): a session on a device of the platform and its capabilities, a PNG screenshot, the page source, the home and back keys, the switch between the apps, `mobile: shell` (skipped when the farm does not allow it), the demo app installed and used (typing, rotation), Chrome and Safari with a local page and `https://example.com`, Settings of iOS, and the release of the device after the end of a session:

```
MCLOUD_URL=https://mcloud.example.com MCLOUD_TOKEN=<access token> mvn clean test -Dsuite=mcloud_smoke_android
MCLOUD_URL=https://mcloud.example.com MCLOUD_TOKEN=<access token> mvn clean test -Dsuite=mcloud_smoke_ios -Dthread_count=2
```

Safari of a real iPhone is automated through its Web Inspector: turn on Settings › Apps › Safari › Advanced › Web Inspector (iOS 17 and earlier: Settings › Safari › Advanced) on the iOS devices once, otherwise the Safari sessions fail with `The remote debugger did not return any connected web applications`.

The sample suites `android`, `android-dragAndDrop`, `ios-preferences` and `ios-safari` run on the farm the same way (`-Dsuite=android`); without `MCLOUD_URL` they use the `selenium_url` and the capabilities of `_config.properties`. A `-Dcapabilities.<name>=<value>` wins over the capabilities of the suite. Run the suites of one platform at a time: the farm settings are set for the whole run.
